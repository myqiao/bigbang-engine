program Prei_35;

uses
  Forms,
  Rei_35 in 'REI_35.PAS' {Rei40_35};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_35, Rei40_35);
  Application.Run;
end.
