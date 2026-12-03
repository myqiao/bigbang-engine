program Prei_05;

uses
  Forms,
  Rei_05 in 'REI_05.PAS' {Rei40_05};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_05, Rei40_05);
  Application.Run;
end.
