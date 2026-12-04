program Prei_02;

uses
  Forms,
  Rei_02 in 'REI_02.PAS' {Rei40_02};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_02, Rei40_02);
  Application.Run;
end.
